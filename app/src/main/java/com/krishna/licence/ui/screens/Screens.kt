package com.krishna.licence.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishna.licence.BuildConfig
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.krishna.licence.ui.auth.AuthViewModel
import com.krishna.licence.ui.components.*
import com.krishna.licence.ui.subscription.SubscriptionViewModel

@Composable
fun AppNavigation() {
  val nav = rememberNavController()
  val authViewModel: AuthViewModel = hiltViewModel()
  val authState by authViewModel.state.collectAsState()
  
  // Check auth status on app start
  LaunchedEffect(Unit) {
    authViewModel.checkAuthStatus()
  }
  
  // Navigate based on auth state
  LaunchedEffect(authState.isAuthenticated) {
    if (authState.isAuthenticated) {
      nav.navigate("home") { 
        popUpTo("login") { inclusive = true } 
      }
    } else {
      nav.navigate("login") { 
        popUpTo("home") { inclusive = true } 
      }
    }
  }
  
  NavHost(navController = nav, startDestination = "login") {
    composable("login") { LoginScreen(nav) }
    composable("signup") { SignupScreen(nav) }
    composable("home") { HomeScreen(nav) }
    composable("subscriptions") { SubscriptionsScreen(nav) }
    composable("profile") { ProfileScreen(nav) }
  }
}

@Composable
fun LoginScreen(nav: NavHostController, vm: AuthViewModel = hiltViewModel()) {
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  val state by vm.state.collectAsState()
  
  if (state.isAuthenticated) {
    LaunchedEffect(Unit) { nav.navigate("home") { popUpTo("login") { inclusive = true } } }
  }
  
  GradientBackground {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      AppCard {
        AppTitle(
          title = "Welcome Back",
          subtitle = "Sign in to your account"
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        AppTextField(
          value = email,
          onValueChange = { email = it },
          label = "Email",
          leadingIcon = Icons.Default.Email
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        AppTextField(
          value = password,
          onValueChange = { password = it },
          label = "Password",
          isPassword = !passwordVisible,
          leadingIcon = Icons.Default.Lock,
          trailingIcon = Icons.Default.Info,
          onTrailingIconClick = { passwordVisible = !passwordVisible }
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Show debug mode indicator
        if (BuildConfig.DEBUG) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
          ) {
            Text(
              text = "🔧 Debug Mode: Security checks disabled for development",
              modifier = Modifier.padding(16.dp),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              style = MaterialTheme.typography.bodySmall
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
        }
        
        // Show security warning if present (only in release builds)
        state.securityWarning?.let { warning ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
          ) {
            Text(
              text = "Security Warning: $warning",
              modifier = Modifier.padding(16.dp),
              color = MaterialTheme.colorScheme.onErrorContainer,
              style = MaterialTheme.typography.bodySmall
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
        }
        
        AppButton(
          text = "Sign In",
          onClick = { vm.login(email, password) },
          loading = state.loading,
          enabled = email.isNotBlank() && password.isNotBlank()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        TextButton(
          onClick = { nav.navigate("signup") },
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Don't have an account? Sign up",
            color = MaterialTheme.colorScheme.primary
          )
        }
        
        if (state.error != null) {
          Spacer(modifier = Modifier.height(16.dp))
          ErrorMessage(message = state.error!!)
        }
      }
    }
  }
}

@Composable
fun SignupScreen(nav: NavHostController, vm: AuthViewModel = hiltViewModel()) {
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  val state by vm.state.collectAsState()
  
  if (state.isAuthenticated) {
    LaunchedEffect(Unit) { nav.navigate("home") { popUpTo("signup") { inclusive = true } } }
  }
  
  GradientBackground {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      item {
        // Back button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Start
        ) {
          IconButton(onClick = { nav.popBackStack() }) {
            Icon(
              imageVector = Icons.Default.ArrowBack,
              contentDescription = "Back",
              tint = MaterialTheme.colorScheme.onBackground
            )
          }
        }
      }
      
      item {
        AppCard {
          AppTitle(
            title = "Create Account",
            subtitle = "Join us today"
          )
          
          Spacer(modifier = Modifier.height(32.dp))
          
          AppTextField(
            value = name,
            onValueChange = { name = it },
            label = "Full Name",
            leadingIcon = Icons.Default.Person
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          AppTextField(
            value = phone,
            onValueChange = { phone = it },
            label = "Phone Number (Optional)",
            leadingIcon = Icons.Default.Phone
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          AppTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            leadingIcon = Icons.Default.Email
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          AppTextField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            isPassword = !passwordVisible,
            leadingIcon = Icons.Default.Lock,
            trailingIcon = Icons.Default.Info,
            onTrailingIconClick = { passwordVisible = !passwordVisible }
          )
          
          Spacer(modifier = Modifier.height(24.dp))
          
          AppButton(
            text = "Create Account",
            onClick = { vm.signup(email, password, name, phone.ifBlank { null }) },
            loading = state.loading,
            enabled = name.isNotBlank() && email.isNotBlank() && password.isNotBlank()
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          TextButton(
            onClick = { nav.navigate("login") },
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Already have an account? Sign in",
              color = MaterialTheme.colorScheme.primary
            )
          }
          
          if (state.error != null) {
            Spacer(modifier = Modifier.height(16.dp))
            ErrorMessage(message = state.error!!)
          }
        }
      }
    }
  }
}

@Composable
fun HomeScreen(nav: NavHostController, vm: SubscriptionViewModel = hiltViewModel()) {
  val state by vm.state.collectAsState()
  
  LaunchedEffect(Unit) { vm.refresh() }
  
  GradientBackground {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)
    ) {
      item {
        AppCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Welcome back!",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
              )
              Text(
                text = "Manage your subscriptions",
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            IconButton(onClick = { nav.navigate("profile") }) {
              Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Profile",
                tint = MaterialTheme.colorScheme.primary
              )
            }
          }
        }
      }
      
      item {
        Spacer(modifier = Modifier.height(16.dp))
      }
      
      item {
        AppCard {
          Text(
            text = "Current Subscription",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          if (state.current != null) {
            SubscriptionCard(subscription = state.current!!)
          } else {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
              ),
              shape = MaterialTheme.shapes.medium
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Icon(
                  imageVector = Icons.Default.Star,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "No active subscription",
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        }
      }
      
      item {
        Spacer(modifier = Modifier.height(16.dp))
      }
      
      item {
        AppCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Quick Actions",
              fontSize = 18.sp,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            TextButton(onClick = { nav.navigate("subscriptions") }) {
              Text("View All")
            }
          }
          
          Spacer(modifier = Modifier.height(16.dp))
          
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            QuickActionButton(
              text = "Request New",
              icon = Icons.Default.Add,
              onClick = { nav.navigate("subscriptions") },
              modifier = Modifier.weight(1f)
            )
            QuickActionButton(
              text = "History",
              icon = Icons.Default.List,
              onClick = { nav.navigate("subscriptions") },
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
      
      if (state.error != null) {
        item {
          Spacer(modifier = Modifier.height(16.dp))
          ErrorMessage(message = state.error!!)
        }
      }
    }
  }
}

@Composable
fun SubscriptionsScreen(nav: NavHostController, vm: SubscriptionViewModel = hiltViewModel()) {
  val state by vm.state.collectAsState()
  var packIdInput by remember { mutableStateOf("1") }
  val isRequestEnabled = !state.loading && packIdInput.toIntOrNull() != null
  
  LaunchedEffect(Unit) { vm.refresh() }
  
  GradientBackground {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)
    ) {
      item {
        // Back button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Start
        ) {
          IconButton(onClick = { nav.popBackStack() }) {
            Icon(
              imageVector = Icons.Default.ArrowBack,
              contentDescription = "Back",
              tint = MaterialTheme.colorScheme.onBackground
            )
          }
        }
      }
      
      item {
        Spacer(modifier = Modifier.height(8.dp))
      }
      
      item {
        AppCard {
          Text(
            text = "Request New Subscription",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          AppTextField(
            value = packIdInput,
            onValueChange = { packIdInput = it },
            label = "Pack ID",
            leadingIcon = Icons.Default.Info
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            AppButton(
              text = "Request",
              onClick = { packIdInput.toIntOrNull()?.let { vm.request(it) } },
              enabled = isRequestEnabled,
              loading = state.loading,
              modifier = Modifier.weight(1f)
            )
            AppOutlinedButton(
              text = "Deactivate",
              onClick = { vm.deactivate() },
              enabled = !state.loading,
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
      
      item {
        Spacer(modifier = Modifier.height(16.dp))
      }
      
      item {
        AppCard {
          Text(
            text = "Subscription History",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
          )
          
          Spacer(modifier = Modifier.height(16.dp))
          
          if (state.history.isNotEmpty()) {
            state.history.forEach { subscription ->
              SubscriptionCard(subscription = subscription)
              Spacer(modifier = Modifier.height(8.dp))
            }
          } else {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
              ),
              shape = MaterialTheme.shapes.medium
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Icon(
                  imageVector = Icons.Default.List,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "No subscription history",
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        }
      }
      
      if (state.error != null) {
        item {
          Spacer(modifier = Modifier.height(16.dp))
          ErrorMessage(message = state.error!!)
        }
      }
    }
  }
}

@Composable
fun ProfileScreen(nav: NavHostController, vm: AuthViewModel = hiltViewModel()) {
  val state by vm.state.collectAsState()
  
  LaunchedEffect(Unit) { 
    vm.refreshProfile() 
  }
  
  GradientBackground {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      item {
        // Back button
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Start
        ) {
          IconButton(onClick = { nav.popBackStack() }) {
            Icon(
              imageVector = Icons.Default.ArrowBack,
              contentDescription = "Back",
              tint = MaterialTheme.colorScheme.onBackground
            )
          }
        }
      }
      
      item {
        Spacer(modifier = Modifier.height(8.dp))
      }
      
      item {
        AppCard {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Icon(
              imageVector = Icons.Default.AccountCircle,
              contentDescription = null,
              modifier = Modifier.size(80.dp),
              tint = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
              text = state.name ?: "Loading...",
              fontSize = 24.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface
            )
            
            Text(
              text = "Customer",
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      }
      
      item {
        Spacer(modifier = Modifier.height(16.dp))
      }
      
      item {
        AppCard {
          Column {
            Text(
              text = "Profile Information",
              fontSize = 18.sp,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            ProfileInfoRow(
              label = "Name",
              value = state.name ?: "Not available"
            )
            
            ProfileInfoRow(
              label = "Email",
              value = state.email ?: "Not available"
            )
            
            ProfileInfoRow(
              label = "Phone",
              value = state.phone ?: "Not provided"
            )
            
            ProfileInfoRow(
              label = "API Key",
              value = state.apiKey?.take(20) + "..." ?: "Not available",
              isSensitive = true
            )
          }
        }
      }
      
      item {
        Spacer(modifier = Modifier.height(16.dp))
      }
      
      item {
        AppCard {
          Column {
            Text(
              text = "Account Actions",
              fontSize = 18.sp,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            AppButton(
              text = "Refresh Profile",
              onClick = { vm.refreshProfile() },
              loading = state.profileLoading,
              variant = ButtonVariant.Secondary
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            AppButton(
              text = "Sign Out",
              onClick = { 
                vm.logout()
                nav.navigate("login") { popUpTo(0) }
              },
              variant = ButtonVariant.Outlined
            )
          }
        }
      }
      
      if (state.error != null) {
        item {
          Spacer(modifier = Modifier.height(16.dp))
          ErrorMessage(message = state.error!!)
        }
      }
    }
  }
}

@Composable
fun SubscriptionCard(subscription: com.krishna.licence.domain.model.Subscription) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
      containerColor = when (subscription.status) {
        "active" -> Color(0xFFE8F5E8)
        "requested" -> Color(0xFFFFF3E0)
        "approved" -> Color(0xFFE3F2FD)
        "inactive" -> Color(0xFFF3E5F5)
        else -> MaterialTheme.colorScheme.surfaceVariant
      }
    ),
    shape = MaterialTheme.shapes.medium
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = when (subscription.status) {
          "active" -> Icons.Default.CheckCircle
          "requested" -> Icons.Default.Info
          "approved" -> Icons.Default.ThumbUp
          "inactive" -> Icons.Default.Close
          else -> Icons.Default.Info
        },
        contentDescription = null,
        tint = when (subscription.status) {
          "active" -> Color(0xFF2E7D32)
          "requested" -> Color(0xFFF57C00)
          "approved" -> Color(0xFF1976D2)
          "inactive" -> Color(0xFF7B1FA2)
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
      )
      
      Spacer(modifier = Modifier.width(12.dp))
      
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Subscription #${subscription.id}",
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface
        )
        Text(
          text = subscription.status.replaceFirstChar { it.uppercase() },
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodySmall
        )
      }
    }
  }
}

@Composable
fun QuickActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    onClick = onClick,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.primaryContainer
    )
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(24.dp)
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = text,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center
      )
    }
  }
}

@Composable
fun ProfileInfoRow(
    label: String,
    value: String,
    isSensitive: Boolean = false
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(1f)
    )
    Text(
      text = if (isSensitive) "••••••••••••••••••••" else value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
      textAlign = TextAlign.End
    )
  }
}

